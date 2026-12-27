package com.kazemieh.data.workspace

import com.kazemieh.common.AppResult
import com.kazemieh.domain.workspace.WorkspaceRepository
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class OfflineDraftSyncState { PENDING, SYNCED, CONFLICT, FAILED }

@Serializable
data class OfflineAgentDraft(
    val clientIdempotencyKey: String,
    val clusterId: String? = null,
    val shopName: String,
    val payloadJson: String = "{}",
    val state: OfflineDraftSyncState = OfflineDraftSyncState.PENDING,
)

/**
 * Local device offline draft queue for Field Agents.
 * - Stores drafts keyed by clientIdempotencyKey (deduplicated).
 * - Syncs idempotently to the server with explicit conflict/failure states.
 * - Exposes purgeAll() to wipe local PII/drafts on sign-out.
 * - Contains zero financial/order/wallet fields.
 */
class AgentOfflineDraftQueue(
    private val settings: Settings,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    companion object {
        private const val KEY = "agent_offline_drafts_v1"
    }

    fun list(): List<OfflineAgentDraft> {
        val raw = settings.getStringOrNull(KEY) ?: return emptyList()
        return runCatching { json.decodeFromString<List<OfflineAgentDraft>>(raw) }.getOrDefault(emptyList())
    }

    fun enqueue(draft: OfflineAgentDraft): OfflineAgentDraft {
        require(draft.clientIdempotencyKey.isNotBlank()) { "clientIdempotencyKey must not be blank" }
        require(draft.shopName.isNotBlank()) { "shopName must not be blank" }
        val current = list().toMutableList()
        val existingIdx = current.indexOfFirst { it.clientIdempotencyKey == draft.clientIdempotencyKey }
        if (existingIdx >= 0) {
            return current[existingIdx]
        }
        current.add(draft.copy(state = OfflineDraftSyncState.PENDING))
        persist(current)
        return draft
    }

    suspend fun syncPending(workspaceRepository: WorkspaceRepository): List<OfflineAgentDraft> {
        val current = list().toMutableList()
        for (i in current.indices) {
            val item = current[i]
            if (item.state == OfflineDraftSyncState.SYNCED) continue
            when (val res = workspaceRepository.syncAgentDraft(item.clusterId, item.clientIdempotencyKey, item.shopName, item.payloadJson)) {
                is AppResult.Success -> current[i] = item.copy(state = OfflineDraftSyncState.SYNCED)
                is AppResult.Error -> {
                    val isConflict = res.code == 409 ||
                        res.message.toString().contains("409") ||
                        res.message.toString().contains("conflict", ignoreCase = true)
                    current[i] = item.copy(
                        state = if (isConflict) OfflineDraftSyncState.CONFLICT else OfflineDraftSyncState.FAILED,
                    )
                }
                AppResult.Loading -> Unit
            }
        }
        persist(current)
        return current
    }

    fun purgeAll() {
        settings.remove(KEY)
    }

    private fun persist(items: List<OfflineAgentDraft>) {
        settings.putString(KEY, json.encodeToString(items))
    }
}
