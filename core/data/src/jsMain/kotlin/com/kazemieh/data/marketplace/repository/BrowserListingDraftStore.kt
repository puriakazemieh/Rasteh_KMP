package com.kazemieh.data.marketplace.repository

import com.kazemieh.domain.marketplace.ListingDraftRecord
import com.kazemieh.domain.marketplace.ListingDraftStore
import kotlinx.browser.window
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Draft media can exceed localStorage quotas. Keep it in the origin's private IndexedDB store. */
internal class BrowserListingDraftStore : ListingDraftStore {
    override suspend fun load(account: Long): ListingDraftRecord? =
        transact("readonly") { store -> store.get(account.toString()) }?.let { Json.decodeFromString(it) }

    override suspend fun save(account: Long, record: ListingDraftRecord) {
        require(record.fields.firstOrNull()?.toLongOrNull() == account)
        transact("readwrite") { store -> store.put(Json.encodeToString(ListingDraftRecord.serializer(), record), account.toString()) }
    }

    override suspend fun clear(account: Long) {
        transact("readwrite") { store -> store.delete(account.toString()) }
    }

    private suspend fun transact(mode: String, action: (dynamic) -> dynamic): String? {
        val database = open()
        try {
            return suspendCancellableCoroutine { continuation ->
                val transaction = database.transaction("drafts", mode)
                val request = action(transaction.objectStore("drafts"))
                var value: String? = null
                request.onsuccess = { _: dynamic -> value = request.result as? String }
                transaction.oncomplete = { _: dynamic -> if (continuation.isActive) continuation.resume(value) }
                transaction.onabort = { _: dynamic ->
                    if (continuation.isActive) continuation.resumeWithException(IllegalStateException("Could not store listing draft"))
                }
                continuation.invokeOnCancellation { runCatching { transaction.abort() } }
            }
        } finally {
            database.close()
        }
    }

    private suspend fun open(): dynamic = suspendCancellableCoroutine { continuation ->
        val storage = window.asDynamic().indexedDB
        if (storage == null) {
            continuation.resumeWithException(IllegalStateException("Draft storage is unavailable"))
            return@suspendCancellableCoroutine
        }
        val request = storage.open("rasteh-listing-drafts", 1)
        request.onupgradeneeded = { _: dynamic -> request.result.createObjectStore("drafts") }
        request.onsuccess = { _: dynamic ->
            if (continuation.isActive) continuation.resume(request.result) else request.result.close()
        }
        request.onerror = { _: dynamic ->
            if (continuation.isActive) continuation.resumeWithException(IllegalStateException("Could not open listing drafts"))
        }
    }
}
