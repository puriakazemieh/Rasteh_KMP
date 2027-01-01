package com.kazemieh.data.marketplace.repository

import com.kazemieh.domain.marketplace.ProductDraft
import com.kazemieh.domain.marketplace.ProductDraftStore
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ProductDraftStoreImpl(
    private val settings: Settings,
    private val owner: () -> Long?,
) : ProductDraftStore {
    private var saved: Pair<String, Snapshot>? = null
    private var photo: String? = null

    @Serializable
    private data class Snapshot(val draft: ProductDraft, val media: String? = null, val parts: Int = 0)

    private fun key() = "vendor_product_draft_v1:${checkNotNull(owner())}"

    override fun load(): ProductDraft? {
        val key = key()
        val snapshot = settings.getStringOrNull(key)?.let { Json.decodeFromString<Snapshot>(it) } ?: return null
        photo = snapshot.media?.let { id ->
            buildString {
                repeat(snapshot.parts) { append(checkNotNull(settings.getStringOrNull("$key:$id:$it"))) }
            }
        }
        saved = key to snapshot
        return snapshot.draft.copy(photo = photo)
    }

    @OptIn(ExperimentalUuidApi::class)
    override fun save(draft: ProductDraft) {
        val key = key()
        if (saved?.first != key && settings.hasKey(key)) load()
        val prior = saved?.takeIf { it.first == key }?.second
        val changed = draft.photo != photo || saved?.first != key
        val media = if (changed) draft.photo?.let { Uuid.random().toString() } else prior?.media
        val pieces = if (changed) draft.photo?.chunked(4000).orEmpty() else emptyList()
        val snapshot = Snapshot(draft.copy(photo = null), media, if (changed) pieces.size else prior?.parts ?: 0)
        try {
            if (media != null && changed) pieces.forEachIndexed { index, part -> settings.putString("$key:$media:$index", part) }
            settings.putString(key, Json.encodeToString(Snapshot.serializer(), snapshot))
        } catch (failure: Exception) {
            if (media != null && changed) pieces.indices.forEach { settings.remove("$key:$media:$it") }
            throw failure
        }
        if (changed) removeMedia(key, prior)
        photo = draft.photo
        saved = key to snapshot
    }

    override fun clear() {
        val key = key()
        val snapshot = saved?.takeIf { it.first == key }?.second
        settings.remove(key)
        removeMedia(key, snapshot)
        saved = null
        photo = null
    }

    private fun removeMedia(key: String, snapshot: Snapshot?) {
        snapshot?.media?.let { id -> repeat(snapshot.parts) { settings.remove("$key:$id:$it") } }
    }
}
