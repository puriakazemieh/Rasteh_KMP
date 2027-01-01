package com.kazemieh.domain.marketplace

@kotlinx.serialization.Serializable
data class ListingDraftRecord(val fields: List<String>, val picture: String?)

interface ListingDraftStore {
    suspend fun load(account: Long): ListingDraftRecord?
    suspend fun save(account: Long, record: ListingDraftRecord)
    suspend fun clear(account: Long)
}
