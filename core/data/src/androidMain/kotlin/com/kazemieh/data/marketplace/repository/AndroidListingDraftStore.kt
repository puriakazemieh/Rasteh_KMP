package com.kazemieh.data.marketplace.repository

import android.content.Context
import android.util.AtomicFile
import com.kazemieh.domain.marketplace.ListingDraftRecord
import com.kazemieh.domain.marketplace.ListingDraftStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException

internal class AndroidListingDraftStore(context: Context) : ListingDraftStore {
    private val directory = File(context.noBackupFilesDir, "listing-drafts")
    private val mutex = Mutex()

    override suspend fun load(account: Long): ListingDraftRecord? = guarded {
        try {
            Json.decodeFromString<ListingDraftRecord>(file(account).readFully().decodeToString())
        } catch (_: FileNotFoundException) {
            null
        }
    }

    override suspend fun save(account: Long, record: ListingDraftRecord) = guarded {
        require(record.fields.firstOrNull()?.toLongOrNull() == account)
        check(directory.isDirectory || directory.mkdirs())
        val target = file(account)
        val output = target.startWrite()
        try {
            output.write(Json.encodeToString(ListingDraftRecord.serializer(), record).encodeToByteArray())
            target.finishWrite(output)
        } catch (error: Exception) {
            target.failWrite(output)
            throw error
        }
    }

    override suspend fun clear(account: Long) = guarded { file(account).delete() }

    private fun file(account: Long) = AtomicFile(File(directory, "$account.json"))

    private suspend fun <T> guarded(action: () -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock { action() }
    }
}
