package com.kazemieh.data.marketplace

import com.kazemieh.data.marketplace.repository.ProductDraftStoreImpl
import com.kazemieh.domain.marketplace.ProductDraft
import com.russhwolf.settings.Settings
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProductDraftStoreTest {
    @Test
    fun restoresLargeMediaAndRequestAcrossInstancesWithoutCrossingAccounts() {
        val values = mutableMapOf<String, String>()
        val settings = Proxy.newProxyInstance(Settings::class.java.classLoader, arrayOf(Settings::class.java)) { _, method, args ->
            val key = args.first() as String
            when (method.name) {
                "getStringOrNull" -> values[key]
                "hasKey" -> key in values
                "putString" -> {
                    val value = args[1] as String
                    check(value.length <= 8192)
                    values[key] = value
                    null
                }
                "remove" -> {
                    values.remove(key)
                    null
                }
                else -> error(method.name)
            }
        } as Settings

        val draft = ProductDraft(7, "a".repeat(24000), "fixture", requestId = "publication-fixture")
        ProductDraftStoreImpl(settings) { 1 }.save(draft)
        val reopened = ProductDraftStoreImpl(settings) { 1 }
        assertEquals(draft, reopened.load())
        assertNull(ProductDraftStoreImpl(settings) { 2 }.load())
        val edited = draft.copy(title = "restored title")
        reopened.save(edited)
        assertEquals(edited, ProductDraftStoreImpl(settings) { 1 }.load())
        reopened.clear()
        assertNull(ProductDraftStoreImpl(settings) { 1 }.load())
        assertEquals(emptyMap(), values)
    }
}
