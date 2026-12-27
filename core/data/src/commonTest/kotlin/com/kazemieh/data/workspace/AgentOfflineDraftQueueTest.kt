package com.kazemieh.data.workspace

import com.kazemieh.common.AppResult
import com.kazemieh.domain.workspace.AdminExceptionQueue
import com.kazemieh.domain.workspace.AgentWorkspaceSummary
import com.kazemieh.domain.workspace.VendorShopSummary
import com.kazemieh.domain.workspace.VendorTodayProjection
import com.kazemieh.domain.workspace.WorkspaceRepository
import com.russhwolf.settings.Settings
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class InMemorySettings : Settings {
    private val map = mutableMapOf<String, Any>()
    override val keys: Set<String> get() = map.keys.toSet()
    override val size: Int get() = map.size
    override fun clear() = map.clear()
    override fun remove(key: String) { map.remove(key) }
    override fun hasKey(key: String): Boolean = map.containsKey(key)
    override fun putInt(key: String, value: Int) { map[key] = value }
    override fun getInt(key: String, defaultValue: Int): Int = map[key] as? Int ?: defaultValue
    override fun getIntOrNull(key: String): Int? = map[key] as? Int
    override fun putLong(key: String, value: Long) { map[key] = value }
    override fun getLong(key: String, defaultValue: Long): Long = map[key] as? Long ?: defaultValue
    override fun getLongOrNull(key: String): Long? = map[key] as? Long
    override fun putString(key: String, value: String) { map[key] = value }
    override fun getString(key: String, defaultValue: String): String = map[key] as? String ?: defaultValue
    override fun getStringOrNull(key: String): String? = map[key] as? String
    override fun putFloat(key: String, value: Float) { map[key] = value }
    override fun getFloat(key: String, defaultValue: Float): Float = map[key] as? Float ?: defaultValue
    override fun getFloatOrNull(key: String): Float? = map[key] as? Float
    override fun putDouble(key: String, value: Double) { map[key] = value }
    override fun getDouble(key: String, defaultValue: Double): Double = map[key] as? Double ?: defaultValue
    override fun getDoubleOrNull(key: String): Double? = map[key] as? Double
    override fun putBoolean(key: String, value: Boolean) { map[key] = value }
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = map[key] as? Boolean ?: defaultValue
    override fun getBooleanOrNull(key: String): Boolean? = map[key] as? Boolean
}

class AgentOfflineDraftQueueTest {
    @Test
    fun deduplicatesEnqueueSyncsIdempotentlyAndPurgesOnLogout() = runBlocking {
        val queue = AgentOfflineDraftQueue(InMemorySettings())
        queue.enqueue(OfflineAgentDraft("key-1", null, "الکتریکی نور"))
        queue.enqueue(OfflineAgentDraft("key-1", null, "الکتریکی نور"))
        queue.enqueue(OfflineAgentDraft("key-2", null, "الکتریکی تکراری"))

        assertEquals(2, queue.list().size)

        val fakeRepo = object : WorkspaceRepository {
            override suspend fun listVendorShops(): AppResult<List<VendorShopSummary>> = AppResult.Success(emptyList())
            override suspend fun getVendorToday(shopLocationId: String): AppResult<VendorTodayProjection> = error("unused")
            override suspend fun getAgentSummary(): AppResult<AgentWorkspaceSummary> = error("unused")
            override suspend fun getAdminExceptions(): AppResult<AdminExceptionQueue> = error("unused")
            override suspend fun syncAgentDraft(clusterId: String?, clientIdempotencyKey: String, shopName: String, payloadJson: String): AppResult<Unit> =
                if (clientIdempotencyKey == "key-1") AppResult.Success(Unit) else AppResult.Error("409 conflict", code = 409)
        }

        val synced = queue.syncPending(fakeRepo)
        assertEquals(OfflineDraftSyncState.SYNCED, synced.first { it.clientIdempotencyKey == "key-1" }.state)
        assertEquals(OfflineDraftSyncState.CONFLICT, synced.first { it.clientIdempotencyKey == "key-2" }.state)

        queue.purgeAll()
        assertTrue(queue.list().isEmpty())
    }
}
