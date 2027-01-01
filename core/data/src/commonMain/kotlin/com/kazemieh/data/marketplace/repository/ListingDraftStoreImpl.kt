package com.kazemieh.data.marketplace.repository

import com.kazemieh.domain.marketplace.ListingDraftRecord
import com.kazemieh.domain.marketplace.ListingDraftStore
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ListingDraftStoreImpl(
    private val settings: Settings,
    private val flush: () -> Unit = {},
) : ListingDraftStore {
    @Serializable
    private data class Snapshot(val fields: List<String>, val media: String? = null, val parts: Int = 0)

    private val gate = Mutex()
    private var cached: Pair<Long, ListingDraftRecord>? = null

    override suspend fun load(account: Long): ListingDraftRecord? = guarded { read(account) }

    private fun read(account: Long): ListingDraftRecord? {
        val key = key(account)
        val snapshot = snapshot(key) ?: return null
        val photo = snapshot.media?.takeIf { snapshot.parts in 1..4200 }?.let { id ->
            List(snapshot.parts) { settings.getStringOrNull("$key:$id:$it") }
                .takeIf { pieces -> pieces.none { it == null } }?.joinToString("")
        }
        return ListingDraftRecord(snapshot.fields, photo).also { cached = account to it }
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun save(account: Long, record: ListingDraftRecord) = guarded {
        require(record.fields.firstOrNull()?.toLongOrNull() == account)
        require((record.picture?.length ?: 0) <= 16_777_224)
        val key = key(account)
        val previous = snapshot(key)
        val stored = cached?.takeIf { it.first == account }?.second ?: read(account)
        if (record == stored) return@guarded
        val changed = record.picture != stored?.picture || (record.picture == null && previous?.media != null)
        val pieces = if (changed) record.picture?.chunked(4000).orEmpty() else emptyList()
        val media = if (changed) record.picture?.let { Uuid.random().toString() } else previous?.media
        val next = Snapshot(record.fields, media, if (changed) pieces.size else previous?.parts ?: 0)
        try {
            if (media != null && changed) pieces.forEachIndexed { i, chunk -> settings.putString("$key:$media:$i", chunk) }
            settings.putString(key, Json.encodeToString(Snapshot.serializer(), next))
        } catch (error: Exception) {
            if (changed) removeMedia(key, next)
            throw error
        }
        if (changed) removeMedia(key, previous)
        cached = account to record
        flush()
    }

    override suspend fun clear(account: Long) = guarded {
        val key = key(account)
        settings.remove(key)
        settings.keys.filter { it.startsWith("$key:") }.forEach(settings::remove)
        if (cached?.first == account) cached = null
        flush()
    }

    private suspend fun <T> guarded(block: () -> T): T = withContext(Dispatchers.Default) {
        gate.withLock { block() }
    }

    private fun snapshot(key: String): Snapshot? =
        settings.getStringOrNull(key)?.let { runCatching { Json.decodeFromString<Snapshot>(it) }.getOrNull() }

    private fun removeMedia(key: String, snapshot: Snapshot?) {
        snapshot?.media?.let { id -> repeat(snapshot.parts.coerceIn(0, 4200)) { settings.remove("$key:$id:$it") } }
    }

    private fun key(account: Long) = "personal_listing_draft_v1:$account"
}
