package com.kazemieh.domain.marketplace

import kotlinx.serialization.Serializable

@Serializable
data class ProductDraft(
    val shopId: Long? = null,
    val photo: String? = null,
    val title: String = "",
    val price: String = "",
    val category: String = "",
    val condition: String = "NEW",
    val stock: String = "",
    val discount: String = "",
    val description: String = "",
    val requestId: String? = null,
)

interface ProductDraftStore {
    fun load(): ProductDraft?
    fun save(draft: ProductDraft)
    fun clear()
}
