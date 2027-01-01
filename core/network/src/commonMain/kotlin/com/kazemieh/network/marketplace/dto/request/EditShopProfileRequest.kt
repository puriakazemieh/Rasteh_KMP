package com.kazemieh.network.marketplace.dto.request

import kotlinx.serialization.Serializable

@Serializable
data class ShopProfileFields(val name: String, val category: String, val address: String, val hours: String, val phone: String)

@Serializable
data class EditShopProfileRequest(val expected: ShopProfileFields, val profile: ShopProfileFields)
