package com.kazemieh.domain.marketplace

data class ShopProfile(
    val name: String, val category: String, val address: String, val hours: String, val phone: String,
) {
    constructor(shop: Shop) : this(shop.name, shop.category.orEmpty(), shop.address.orEmpty(),
        shop.workingHoursJson.orEmpty(), shop.phone.orEmpty())

    val valid: Boolean get() = name.isNotBlank() && name.length <= 180 && category.length <= 120 &&
        address.length <= 255 && hours.length <= 2000 && phone.length <= 30
}
