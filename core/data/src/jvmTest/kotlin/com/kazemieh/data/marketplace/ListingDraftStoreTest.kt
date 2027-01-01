package com.kazemieh.data.marketplace

import com.kazemieh.data.marketplace.repository.ListingDraftStoreImpl
import com.kazemieh.domain.marketplace.ListingDraftRecord
import com.russhwolf.settings.Settings
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ListingDraftStoreTest {
    @Test
    fun restoresPhotoAndKeyAfterReopenAndRemovesMediaOnDelete() = kotlinx.coroutines.runBlocking {
        val values = mutableMapOf<String, String>()
        val settings = Proxy.newProxyInstance(Settings::class.java.classLoader, arrayOf(Settings::class.java)) { _, method, args ->
            when (method.name) {
                "getStringOrNull" -> values[args[0]]
                "getKeys" -> values.keys.toSet()
                "putString" -> {
                    val value = args[1] as String
                    check(value.length <= 8192)
                    values[args[0] as String] = value
                    null
                }
                "remove" -> { values.remove(args[0]); null }
                else -> error(method.name)
            }
        } as Settings
        val record = ListingDraftRecord(listOf("42", "3", "listing-fixture-key"), "a".repeat(45_000) + "\n" + "b".repeat(30_000))
        ListingDraftStoreImpl(settings).save(42, record)
        val reopened = ListingDraftStoreImpl(settings)
        assertNull(reopened.load(43))
        assertEquals(record, reopened.load(42))
        val withoutPhoto = record.copy(picture = null)
        reopened.save(42, withoutPhoto)
        assertEquals(withoutPhoto, ListingDraftStoreImpl(settings).load(42))
        assertEquals(1, values.size)
        reopened.clear(42)
        assertEquals(emptyMap(), values)
    }
}
